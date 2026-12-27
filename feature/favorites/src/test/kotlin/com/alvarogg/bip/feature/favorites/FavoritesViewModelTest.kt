package com.alvarogg.bip.feature.favorites

import app.cash.turbine.test
import com.alvarogg.bip.core.domain.repository.FavoritesRepository
import com.alvarogg.bip.core.model.FavoriteStop
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.core.testing.FakeFavoritesRepository
import com.alvarogg.bip.core.testing.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class FavoritesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val cibeles = FavoriteStop(Stop("72", "Cibeles"), savedAtMillis = 1)
    private val atocha = FavoriteStop(Stop("62", "Atocha"), savedAtMillis = 2)
    private val both = FavoritesUiState(FavoritesContent.Success(listOf(cibeles, atocha)))

    @Test
    fun `shows the saved stops`() = runTest {
        val viewModel = FavoritesViewModel(FakeFavoritesRepository(listOf(cibeles, atocha)))

        viewModel.uiState.test {
            assertEquals(FavoritesUiState(FavoritesContent.Loading), awaitItem())
            assertEquals(both, awaitItem())
        }
    }

    @Test
    fun `without saved stops it is empty, and shows a stop saved in another tab`() = runTest {
        val repository = FakeFavoritesRepository()
        val viewModel = FavoritesViewModel(repository)

        viewModel.uiState.test {
            skipItems(1)
            assertEquals(FavoritesUiState(FavoritesContent.Empty), awaitItem())

            repository.save(cibeles)

            assertEquals(FavoritesUiState(FavoritesContent.Success(listOf(cibeles))), awaitItem())
        }
    }

    @Test
    fun `undoing a removal puts the stop back in its place`() = runTest {
        val viewModel = FavoritesViewModel(FakeFavoritesRepository(listOf(cibeles, atocha)))

        viewModel.uiState.test {
            skipItems(2)

            viewModel.onRemove(cibeles)
            assertEquals(
                FavoritesUiState(FavoritesContent.Success(listOf(atocha)), removed = cibeles),
                expectMostRecentAfterSettling { awaitItem() },
            )

            viewModel.onUndoRemove()
            assertEquals(both, expectMostRecentAfterSettling { awaitItem() })
        }
    }

    @Test
    fun `once the snackbar is gone there is nothing to undo`() = runTest {
        val repository = FakeFavoritesRepository(listOf(cibeles, atocha))
        val viewModel = FavoritesViewModel(repository)

        viewModel.uiState.test {
            skipItems(2)
            viewModel.onRemove(cibeles)
            expectMostRecentAfterSettling { awaitItem() }

            viewModel.onRemovedShown()
            viewModel.onUndoRemove()

            assertEquals(FavoritesUiState(FavoritesContent.Success(listOf(atocha))), awaitItem())
        }
        assertEquals(listOf(atocha), repository.favorites.value)
    }

    @Test
    fun `a database that cannot be read is an error that retry can fix`() = runTest {
        val repository: FavoritesRepository = mockk()
        every { repository.observeFavorites() } returnsMany listOf(
            flow { throw IOException("disk") },
            flowOf(listOf(cibeles, atocha)),
        )
        val viewModel = FavoritesViewModel(repository)

        viewModel.uiState.test {
            skipItems(1)
            assertEquals(FavoritesUiState(FavoritesContent.Error), awaitItem())

            viewModel.onRetry()

            assertEquals(both, awaitItem())
        }
    }

    /** Removing and undoing change the list and the snackbar in two steps: looks at the result of both. */
    private suspend fun expectMostRecentAfterSettling(awaitItem: suspend () -> FavoritesUiState): FavoritesUiState {
        awaitItem()
        return awaitItem()
    }
}
